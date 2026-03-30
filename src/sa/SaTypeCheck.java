package sa;
import util.Type;
import util.Error;
import ts.*;

public class SaTypeCheck extends SaDepthFirstVisitor <Void>{
    private TsItemFct fonctionCourante;

    public SaTypeCheck(SaNode root)
    {
	try{
	    root.accept(this);
	} catch(ErrorException e){
	    System.err.print("ERREUR DE TYPAGE : ");
	    System.err.println(e.getMessage());
	    System.exit(e.getCode());
	} catch(Exception e){}
    }

    public void defaultIn(SaNode node)
    {
    }

    public void defaultOut(SaNode node)
    {
    }

    @Override
    public Void visit(SaDecFonc node) throws Exception {
        defaultIn(node);
        fonctionCourante = node.tsItem;
        if (node.getParametres() != null) node.getParametres().accept(this);
        if (node.getVariable() != null) node.getVariable().accept(this);
        if (node.getCorps() != null) node.getCorps().accept(this);
        defaultOut(node);
        return null;
    }

    // Operateurs arithmetiques : operandes ENTIER

    public Void visit(SaExpAdd node) throws Exception {
        defaultIn(node);
        node.getOp1().accept(this);
        node.getOp2().accept(this);
        if (!Type.checkCompatibility(node.getOp1().getType(), Type.ENTIER) ||
            !Type.checkCompatibility(node.getOp2().getType(), Type.ENTIER))
            throw new ErrorException(Error.TYPE, "exp addition");
        defaultOut(node);
        return null;
    }

    @Override
    public Void visit(SaExpSub node) throws Exception {
        defaultIn(node);
        node.getOp1().accept(this);
        node.getOp2().accept(this);
        if (!Type.checkCompatibility(node.getOp1().getType(), Type.ENTIER) ||
            !Type.checkCompatibility(node.getOp2().getType(), Type.ENTIER))
            throw new ErrorException(Error.TYPE, "exp soustraction");
        defaultOut(node);
        return null;
    }

    @Override
    public Void visit(SaExpMult node) throws Exception {
        defaultIn(node);
        node.getOp1().accept(this);
        node.getOp2().accept(this);
        if (!Type.checkCompatibility(node.getOp1().getType(), Type.ENTIER) ||
            !Type.checkCompatibility(node.getOp2().getType(), Type.ENTIER))
            throw new ErrorException(Error.TYPE, "exp multiplication");
        defaultOut(node);
        return null;
    }

    @Override
    public Void visit(SaExpDiv node) throws Exception {
        defaultIn(node);
        node.getOp1().accept(this);
        node.getOp2().accept(this);
        if (!Type.checkCompatibility(node.getOp1().getType(), Type.ENTIER) ||
            !Type.checkCompatibility(node.getOp2().getType(), Type.ENTIER))
            throw new ErrorException(Error.TYPE, "exp division");
        defaultOut(node);
        return null;
    }

    // Operateurs booleens : operandes BOOL

    @Override
    public Void visit(SaExpAnd node) throws Exception {
        defaultIn(node);
        node.getOp1().accept(this);
        node.getOp2().accept(this);
        if (!Type.checkCompatibility(node.getOp1().getType(), Type.BOOL) ||
            !Type.checkCompatibility(node.getOp2().getType(), Type.BOOL))
            throw new ErrorException(Error.TYPE, "exp et booleen");
        defaultOut(node);
        return null;
    }

    @Override
    public Void visit(SaExpOr node) throws Exception {
        defaultIn(node);
        node.getOp1().accept(this);
        node.getOp2().accept(this);
        if (!Type.checkCompatibility(node.getOp1().getType(), Type.BOOL) ||
            !Type.checkCompatibility(node.getOp2().getType(), Type.BOOL))
            throw new ErrorException(Error.TYPE, "exp ou booleen");
        defaultOut(node);
        return null;
    }

    @Override
    public Void visit(SaExpNot node) throws Exception {
        defaultIn(node);
        node.getOp1().accept(this);
        if (!Type.checkCompatibility(node.getOp1().getType(), Type.BOOL))
            throw new ErrorException(Error.TYPE, "exp non booleen");
        defaultOut(node);
        return null;
    }

    // Comparaisons

    @Override
    public Void visit(SaExpInf node) throws Exception {
        defaultIn(node);
        node.getOp1().accept(this);
        node.getOp2().accept(this);
        if (!Type.checkCompatibility(node.getOp1().getType(), Type.ENTIER) ||
            !Type.checkCompatibility(node.getOp2().getType(), Type.ENTIER))
            throw new ErrorException(Error.TYPE, "exp inferieur");
        defaultOut(node);
        return null;
    }

    @Override
    public Void visit(SaExpEqual node) throws Exception {
        defaultIn(node);
        node.getOp1().accept(this);
        node.getOp2().accept(this);
        if (!Type.checkCompatibility(node.getOp1().getType(), node.getOp2().getType()))
            throw new ErrorException(Error.TYPE, "exp egalite : types incompatibles");
        defaultOut(node);
        return null;
    }

    // Instructions

    @Override
    public Void visit(SaInstAffect node) throws Exception {
        defaultIn(node);
        node.getLhs().accept(this);
        node.getRhs().accept(this);
        if (!Type.checkCompatibility(node.getLhs().getTsItem().getType(), node.getRhs().getType()))
            throw new ErrorException(Error.TYPE, "types incompatibles dans l'affectation");
        defaultOut(node);
        return null;
    }

    @Override
    public Void visit(SaInstSi node) throws Exception {
        defaultIn(node);
        node.getTest().accept(this);
        if (!Type.checkCompatibility(node.getTest().getType(), Type.BOOL))
            throw new ErrorException(Error.TYPE, "condition du si doit etre de type bool");
        if (node.getAlors() != null) node.getAlors().accept(this);
        if (node.getSinon() != null) node.getSinon().accept(this);
        defaultOut(node);
        return null;
    }

    @Override
    public Void visit(SaInstTantQue node) throws Exception {
        defaultIn(node);
        node.getTest().accept(this);
        if (!Type.checkCompatibility(node.getTest().getType(), Type.BOOL))
            throw new ErrorException(Error.TYPE, "condition du tantque doit etre de type bool");
        if (node.getFaire() != null) node.getFaire().accept(this);
        defaultOut(node);
        return null;
    }

    @Override
    public Void visit(SaInstRetour node) throws Exception {
        defaultIn(node);
        node.getVal().accept(this);
        defaultOut(node);
        return null;
    }

    @Override
    public Void visit(SaAppel node) throws Exception {
        defaultIn(node);
        if (node.getArguments() != null) node.getArguments().accept(this);
        SaLExp args = node.getArguments();
        SaLDecVar params = node.tsItem.saDecFonc.getParametres();
        while (args != null && params != null) {
            if (!Type.checkCompatibility(args.getTete().getType(), params.getTete().getType()))
                throw new ErrorException(Error.TYPE,
                    "type d'argument incompatible dans l'appel de " + node.getNom());
            args   = args.getQueue();
            params = params.getQueue();
        }
        defaultOut(node);
        return null;
    }
}
