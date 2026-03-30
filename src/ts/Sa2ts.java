package ts;
import sa.*;
import util.Error;

public class Sa2ts extends SaDepthFirstVisitor <Void> {
    enum Context {
	LOCAL,
	GLOBAL,
	PARAM
    }

    private Ts tableGlobale;
    private Ts tableLocaleCourante;
    private Context context;

    public Ts getTableGlobale(){return this.tableGlobale;}

    public Sa2ts()
    {
	tableGlobale = new Ts();
	tableLocaleCourante = null;
	context = Context.GLOBAL;
    }

    public void defaultIn(SaNode node)
    {
    }

    public void defaultOut(SaNode node)
    {
    }

    @Override
    public Void visit(SaProg node) throws Exception {
        if (node.getVariables() != null) {
            context = Context.GLOBAL;
            node.getVariables().accept(this);
        }
        if (node.getFonctions() != null) {
            node.getFonctions().accept(this);
        }
        return null;
    }

    @Override
    public Void visit(SaDecFonc node) throws Exception {
        if (tableGlobale.getFct(node.getNom()) != null) {
            throw new ErrorException(Error.TS, "double déclaration de la fonction " + node.getNom());
        }

        Ts tableLocale = new Ts();
        tableLocaleCourante = tableLocale;

        // Visit parameters
        if (node.getParametres() != null) {
            context = Context.PARAM;
            node.getParametres().accept(this);
        }

        // Count parameters
        int nbParams = 0;
        SaLDecVar p = node.getParametres();
        while (p != null) {
            nbParams++;
            p = p.getQueue();
        }

        // Visit local variables
        if (node.getVariable() != null) {
            context = Context.LOCAL;
            node.getVariable().accept(this);
        }

        // Add function to global table
        TsItemFct tsItem = tableGlobale.addFct(node.getNom(), node.getTypeRetour(), nbParams, tableLocale, node);
        node.tsItem = tsItem;

        // Visit body
        context = Context.LOCAL;
        if (node.getCorps() != null) {
            node.getCorps().accept(this);
        }

        tableLocaleCourante = null;
        context = Context.GLOBAL;
        return null;
    }

    @Override
    public Void visit(SaDecVar decVar) throws Exception {
        SaDecVarSimple node = (SaDecVarSimple) decVar;
        String identif = node.getNom();
        switch (context) {
            case GLOBAL:
                if (tableGlobale.getVar(identif) != null) {
                    throw new ErrorException(Error.TS, "double déclaration de la variable " + identif);
                }
                node.setTsItem(tableGlobale.addVar(identif, node.getType()));
                break;
            case PARAM:
                if (tableLocaleCourante.getVar(identif) != null) {
                    throw new ErrorException(Error.TS, "double déclaration du paramètre " + identif);
                }
                node.setTsItem(tableLocaleCourante.addParam(identif, node.getType()));
                break;
            case LOCAL:
                if (tableLocaleCourante.getVar(identif) != null) {
                    throw new ErrorException(Error.TS, "double déclaration de la variable locale " + identif);
                }
                if (tableGlobale.getVar(identif) != null) {
                    System.err.println("ATTENTION : la variable locale ou le paramètre " + identif + " masque une variable globale");
                }
                node.setTsItem(tableLocaleCourante.addVar(identif, node.getType()));
                break;
        }
        return null;
    }

    @Override
    public Void visit(SaDecTab node) throws Exception {
        String identif = node.getNom();
        switch (context) {
            case GLOBAL:
                if (tableGlobale.getVar(identif) != null) {
                    throw new ErrorException(Error.TS, "double déclaration du tableau " + identif);
                }
                node.tsItem = tableGlobale.addTab(identif, node.getType(), node.getTaille());
                break;
            case LOCAL:
                if (tableLocaleCourante.getVar(identif) != null) {
                    throw new ErrorException(Error.TS, "double déclaration du tableau local " + identif);
                }
                node.tsItem = tableLocaleCourante.addTab(identif, node.getType(), node.getTaille());
                break;
            default:
                throw new ErrorException(Error.TS, "tableau en contexte invalide");
        }
        return null;
    }

    @Override
    public Void visit(SaVarSimple node) throws Exception {
        String identif = node.getNom();
        TsItemVar item = null;
        if (tableLocaleCourante != null) {
            item = tableLocaleCourante.getVar(identif);
        }
        if (item == null) {
            item = tableGlobale.getVar(identif);
        }
        if (item == null) {
            throw new ErrorException(Error.TS, "variable inconnue : " + identif);
        }
        if (item instanceof TsItemVarTab) {
            throw new ErrorException(Error.TS, "tableau utilisé sans indice : " + identif);
        }
        node.tsItem = (TsItemVarSimple) item;
        return null;
    }

    @Override
    public Void visit(SaVarIndicee node) throws Exception {
        String identif = node.getNom();
        TsItemVar item = null;
        if (tableLocaleCourante != null) {
            item = tableLocaleCourante.getVar(identif);
        }
        if (item == null) {
            item = tableGlobale.getVar(identif);
        }
        if (item == null) {
            throw new ErrorException(Error.TS, "tableau inconnu : " + identif);
        }
        if (!(item instanceof TsItemVarTab)) {
            throw new ErrorException(Error.TS, "variable simple utilisée avec indice : " + identif);
        }
        node.tsItem = item;
        node.getIndice().accept(this);
        return null;
    }

    @Override
    public Void visit(SaAppel node) throws Exception {
        String identif = node.getNom();
        TsItemFct item = tableGlobale.getFct(identif);
        if (item == null) {
            throw new ErrorException(Error.TS, "fonction inconnue : " + identif);
        }

        // Count arguments
        int nbArgs = 0;
        SaLExp a = node.getArguments();
        while (a != null) {
            nbArgs++;
            a = a.getQueue();
        }
        if (nbArgs != item.getNbArgs()) {
            throw new ErrorException(Error.TS, "nombre d'arguments incorrect pour " + identif
                + " : " + nbArgs + " au lieu de " + item.getNbArgs());
        }

        node.tsItem = item;

        if (node.getArguments() != null) {
            node.getArguments().accept(this);
        }
        return null;
    }
}
