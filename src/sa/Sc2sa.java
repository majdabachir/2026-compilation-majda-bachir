package sa;

import lParser.analysis.*;
import lParser.node.*;
import util.Type;

public class Sc2sa extends DepthFirstAdapter
{
    private SaProg saRoot = null;

    public SaProg getRoot()
    {
        return this.saRoot;
    }

    @Override
    public void caseStart(Start node)
    {
        if (node == null || node.getPProgramme() == null) {
            saRoot = new SaProg(null, null);
        } else {
            saRoot = buildProgramme(node.getPProgramme());
        }
    }

    private SaProg buildProgramme(PProgramme node) {
        if (node instanceof ADecvarldecfoncProgramme) {
            ADecvarldecfoncProgramme N = (ADecvarldecfoncProgramme) node;
            return new SaProg(buildListDecVar(N.getListdecvar()), buildListDecFonc(N.getListdecfonc()));
        } else if (node instanceof ALdecfoncProgramme) {
            ALdecfoncProgramme N = (ALdecfoncProgramme) node;
            return new SaProg(null, buildListDecFonc(N.getListdecfonc()));
        }
        return new SaProg(null, null);
    }

    private SaLDecVar buildListDecVar(PListdecvar node) {
        if (node == null) return null;

        if (node instanceof ADecvarldecvarListdecvar) {
            ADecvarldecvarListdecvar N = (ADecvarldecvarListdecvar) node;
            return new SaLDecVar(buildDecVar(N.getDecvar()), buildListDecVarBis(N.getListdecvarbis()));
        }

        if (node instanceof ADecvarListdecvar) {
            ADecvarListdecvar N = (ADecvarListdecvar) node;
            return new SaLDecVar(buildDecVar(N.getDecvar()), null);
        }

        return null;
    }

    private SaLDecVar buildListDecVarBis(PListdecvarbis node) {
        if (node == null) return null;

        if (node instanceof ADecvarListdecvarbis) {
            ADecvarListdecvarbis N = (ADecvarListdecvarbis) node;
            return new SaLDecVar(buildDecVar(N.getDecvar()), buildListDecVarBis(N.getListdecvarbis()));
        }

        if (node instanceof AFinalListdecvarbis) {
            AFinalListdecvarbis N = (AFinalListdecvarbis) node;
            return new SaLDecVar(buildDecVar(N.getDecvar()), null);
        }

        return null;
    }

    private SaDecVar buildDecVar(PDecvar node) {
        if (node == null) return null;
        if (node instanceof ADecvarentierDecvar) {
            ADecvarentierDecvar N = (ADecvarentierDecvar) node;
            return new SaDecVarSimple(N.getIdent().getText(), Type.ENTIER);
        }
        if (node instanceof ADecvarboolDecvar) {
            ADecvarboolDecvar N = (ADecvarboolDecvar) node;
            return new SaDecVarSimple(N.getIdent().getText(), Type.BOOL);
        }
        if (node instanceof ADecvartableauDecvar) {
            ADecvartableauDecvar N = (ADecvartableauDecvar) node;
            return new SaDecTab(N.getIdent().getText(), Type.ENTIER, Integer.parseInt(N.getNombre().getText()));
        }
        if (node instanceof ADecvartableauboolDecvar) {
            ADecvartableauboolDecvar N = (ADecvartableauboolDecvar) node;
            return new SaDecTab(N.getIdent().getText(), Type.BOOL, Integer.parseInt(N.getNombre().getText()));
        }
        return null;
    }

    private Type buildType(POpttype node) {
        if (node == null) return Type.NUL;
        if (node instanceof AEntierOpttype) {
            return Type.ENTIER;
        }
        if (node instanceof ABoolOpttype) {
            return Type.BOOL;
        }
        return Type.NUL;
    }

    private SaLDecFonc buildListDecFonc(PListdecfonc node) {
        if (node == null) return null;

        if (node instanceof ALdecfoncrecListdecfonc) {
            ALdecfoncrecListdecfonc N = (ALdecfoncrecListdecfonc) node;
            return new SaLDecFonc(buildDecFonc(N.getDecfonc()), buildListDecFonc(N.getListdecfonc()));
        }

        if (node instanceof ALdecfoncfinalListdecfonc) {
            ALdecfoncfinalListdecfonc N = (ALdecfoncfinalListdecfonc) node;
            return new SaLDecFonc(buildDecFonc(N.getDecfonc()), null);
        }

        return null;
    }

    private SaDecFonc buildDecFonc(PDecfonc node) {
        if (node == null) return null;

        if (node instanceof AInstrDecfonc) {
            AInstrDecfonc N = (AInstrDecfonc) node;
            return new SaDecFonc(N.getIdent().getText(), buildType(N.getOpttype()), buildListeParam(N.getListeparam()), null, buildBloc(N.getBloc()));
        }

        if (node instanceof ADecvarinstrDecfonc) {
            ADecvarinstrDecfonc N = (ADecvarinstrDecfonc) node;
            return new SaDecFonc(N.getIdent().getText(), buildType(N.getOpttype()), buildListeParam(N.getListeparam()), buildOptDecVar(N.getOptdecvar()), buildBloc(N.getBloc()));
        }

        if (node instanceof AInstrmainDecfonc) {
            AInstrmainDecfonc N = (AInstrmainDecfonc) node;
            return new SaDecFonc("main", Type.NUL, null, null, buildBloc(N.getBloc()));
        }

        if (node instanceof ADecvarinstrmainDecfonc) {
            ADecvarinstrmainDecfonc N = (ADecvarinstrmainDecfonc) node;
            return new SaDecFonc("main", Type.NUL, null, buildOptDecVar(N.getOptdecvar()), buildBloc(N.getBloc()));
        }

        return null;
    }

    private SaLDecVar buildOptDecVar(POptdecvar node) {
        if (node == null) return null;
        if (node instanceof ADecvarOptdecvar) {
            ADecvarOptdecvar N = (ADecvarOptdecvar) node;
            return buildListDecVar(N.getListdecvar());
        }
        return null;
    }

    private SaLDecVar buildListeParam(PListeparam node) {
        if (node == null) return null;

        if (node instanceof AAvecparamListeparam) {
            AAvecparamListeparam N = (AAvecparamListeparam) node;
            return buildListDecVar(N.getListdecvar());
        }

        if (node instanceof ASansparamListeparam) {
            return null;
        }

        return null;
    }

    private SaLInst buildListInst(PListeinst node) {
        if (node == null) return null;

        if (node instanceof ALinstreclisteinstListeinst) {
            ALinstreclisteinstListeinst N = (ALinstreclisteinstListeinst) node;
            return new SaLInst(buildInst(N.getInst()), buildListInst(N.getListeinst()));
        }

        if (node instanceof ALinstfinallisteinstListeinst) {
            return null;
        }

        return null;
    }

    private SaInst buildInst(PInst node) {
        if (node == null) return null;

        if (node instanceof AInstraffectInst) {
            AInstraffectInst N = (AInstraffectInst) node;
            return buildInstraff(N.getInstraff());
        }

        if (node instanceof AIntrsiInst) {
            AIntrsiInst N = (AIntrsiInst) node;
            return buildInstSi(N.getInstrsi());
        }

        if (node instanceof AInstrtantqueInst) {
            AInstrtantqueInst N = (AInstrtantqueInst) node;
            return buildInstTantQue(N.getInstrtantque());
        }

        if (node instanceof AInstrretourInst) {
            AInstrretourInst N = (AInstrretourInst) node;
            return buildInstRetour(N.getInstrretour());
        }

        if (node instanceof AInstrecritureInst) {
            AInstrecritureInst N = (AInstrecritureInst) node;
            return buildInstEcriture(N.getInstrecriture());
        }

        if (node instanceof AInstrappelInst) {
            AInstrappelInst N = (AInstrappelInst) node;
            if (N.getInstrappel() instanceof AInstrappelInstrappel) {
                return buildAppel(((AInstrappelInstrappel) N.getInstrappel()).getAppelfct());
            }
        }

        return null;
    }

    private SaInst buildInstraff(PInstraff node) {
        if (node == null) return null;

        if (node instanceof AInstraffectInstraff) {
            AInstraffectInstraff N = (AInstraffectInstraff) node;
            return new SaInstAffect(buildVar(N.getVar()), buildExp(N.getExp()));
        }

        return null;
    }

    private SaInst buildInstRetour(PInstrretour node) {
        if (node == null) return null;

        if (node instanceof AInstrretourInstrretour) {
            AInstrretourInstrretour N = (AInstrretourInstrretour) node;
            return new SaInstRetour(buildExp(N.getExp()));
        }

        return null;
    }

    private SaInst buildInstEcriture(PInstrecriture node) {
        if (node == null) return null;

        if (node instanceof AInstrecritureInstrecriture) {
            AInstrecritureInstrecriture N = (AInstrecritureInstrecriture) node;
            return new SaInstEcriture(buildExp(N.getExp()));
        }

        return null;
    }

    private SaInst buildInstSi(PInstrsi node) {
        if (node == null) return null;

        if (node instanceof ASanssinomInstrsi) {
            ASanssinomInstrsi N = (ASanssinomInstrsi) node;
            return new SaInstSi(buildExp(N.getExp()), buildBloc(N.getAlors()), null);
        }

        if (node instanceof AAvecsinomInstrsi) {
            AAvecsinomInstrsi N = (AAvecsinomInstrsi) node;
            return new SaInstSi(buildExp(N.getExp()), buildBloc(N.getAlors()), buildBloc(N.getSinon()));
        }

        return null;
    }

    private SaInst buildInstTantQue(PInstrtantque node) {
        if (node == null) return null;
        if (node instanceof AInstrtantqueInstrtantque) {
            AInstrtantqueInstrtantque N = (AInstrtantqueInstrtantque) node;
            return new SaInstTantQue(buildExp(N.getExp()), buildBloc(N.getBloc()));
        }
        return null;
    }

    private SaInst buildBloc(PBloc node) {
        if (node == null) return null;

        if (node instanceof AInstrblocBloc) {
            AInstrblocBloc N = (AInstrblocBloc) node;
            return new SaInstBloc(buildListInst(N.getListeinst()));
        }

        return null;
    }

    private SaExp buildExp(PExp node) {
        if (node == null) return null;

        if (node instanceof AOuExp) {
            AOuExp N = (AOuExp) node;
            return new SaExpOr(buildExp(N.getExp()), buildExp1(N.getExp1()));
        }

        if (node instanceof AExpExp) {
            AExpExp N = (AExpExp) node;
            return buildExp1(N.getExp1());
        }

        return null;
    }

    private SaExp buildExp1(PExp1 node) {
        if (node == null) return null;

        if (node instanceof AEtExp1) {
            AEtExp1 N = (AEtExp1) node;
            return new SaExpAnd(buildExp1(N.getExp1()), buildExp2(N.getExp2()));
        }

        if (node instanceof AExpExp1) {
            AExpExp1 N = (AExpExp1) node;
            return buildExp2(N.getExp2());
        }

        return null;
    }

    private SaExp buildExp2(PExp2 node) {
        if (node == null) return null;

        if (node instanceof AEgalExp2) {
            AEgalExp2 N = (AEgalExp2) node;
            return new SaExpEqual(buildExp2(N.getExp2()), buildExp3(N.getExp3()));
        }

        if (node instanceof AInfExp2) {
            AInfExp2 N = (AInfExp2) node;
            return new SaExpInf(buildExp2(N.getExp2()), buildExp3(N.getExp3()));
        }

        if (node instanceof AExpExp2) {
            AExpExp2 N = (AExpExp2) node;
            return buildExp3(N.getExp3());
        }

        return null;
    }

    private SaExp buildExp3(PExp3 node) {
        if (node == null) return null;

        if (node instanceof APlusExp3) {
            APlusExp3 N = (APlusExp3) node;
            return new SaExpAdd(buildExp3(N.getExp3()), buildExp4(N.getExp4()));
        }

        if (node instanceof AMoinsExp3) {
            AMoinsExp3 N = (AMoinsExp3) node;
            return new SaExpSub(buildExp3(N.getExp3()), buildExp4(N.getExp4()));
        }

        if (node instanceof AExpExp3) {
            AExpExp3 N = (AExpExp3) node;
            return buildExp4(N.getExp4());
        }

        return null;
    }

    private SaExp buildExp4(PExp4 node) {
        if (node == null) return null;

        if (node instanceof AFoisExp4) {
            AFoisExp4 N = (AFoisExp4) node;
            return new SaExpMult(buildExp4(N.getExp4()), buildExp5(N.getExp5()));
        }

        if (node instanceof ADivExp4) {
            ADivExp4 N = (ADivExp4) node;
            return new SaExpDiv(buildExp4(N.getExp4()), buildExp5(N.getExp5()));
        }

        if (node instanceof AExpExp4) {
            AExpExp4 N = (AExpExp4) node;
            return buildExp5(N.getExp5());
        }

        return null;
    }

    private SaExp buildExp5(PExp5 node) {
        if (node == null) return null;

        if (node instanceof ANonExp5) {
            ANonExp5 N = (ANonExp5) node;
            return new SaExpNot(buildExp5(N.getExp5()));
        }

        if (node instanceof AExpExp5) {
            AExpExp5 N = (AExpExp5) node;
            return buildExp6(N.getExp6());
        }

        return null;
    }

    private SaExp buildExp6(PExp6 node) {
        if (node == null) return null;

        if (node instanceof ANombreExp6) {
            ANombreExp6 N = (ANombreExp6) node;
            return new SaExpInt(Integer.parseInt(N.getNombre().getText()));
        }

        if (node instanceof AVraiExp6) {
            return new SaExpVrai();
        }

        if (node instanceof AFauxExp6) {
            return new SaExpFaux();
        }

        if (node instanceof AVarExp6) {
            AVarExp6 N = (AVarExp6) node;
            return new SaExpVar(buildVar(N.getVar()));
        }

        if (node instanceof AAppelfctExp6) {
            AAppelfctExp6 N = (AAppelfctExp6) node;
            return new SaExpAppel(buildAppel(N.getAppelfct()));
        }

        if (node instanceof ALireExp6) {
            return new SaExpLire();
        }

        if (node instanceof AParenthesesExp6) {
            AParenthesesExp6 N = (AParenthesesExp6) node;
            return buildExp(N.getExp());
        }

        return null;
    }

    private SaVar buildVar(PVar node) {
        if (node == null) return null;

        if (node instanceof AVarsimpleVar) {
            AVarsimpleVar N = (AVarsimpleVar) node;
            return new SaVarSimple(N.getIdent().getText());
        }

        if (node instanceof AVartabVar) {
            AVartabVar N = (AVartabVar) node;
            return new SaVarIndicee(N.getIdent().getText(), buildExp(N.getExp()));
        }

        return null;
    }

    private SaAppel buildAppel(PAppelfct node) {
        if (node == null) return null;

        if (node instanceof AAppelfctAppelfct) {
            AAppelfctAppelfct N = (AAppelfctAppelfct) node;
            return new SaAppel(N.getIdent().getText(), buildListeExp(N.getListeexp()));
        }

        return null;
    }

    private SaLExp buildListeExp(PListeexp node) {
        if (node == null) return null;

        if (node instanceof ARecursiflisteexpListeexp) {
            ARecursiflisteexpListeexp N = (ARecursiflisteexpListeexp) node;
            return new SaLExp(buildExp(N.getExp()), buildListeExpBis(N.getListeexpbis()));
        }

        if (node instanceof AFinallisteexpListeexp) {
            return null;
        }

        return null;
    }

    private SaLExp buildListeExpBis(PListeexpbis node) {
        if (node == null) return null;

        if (node instanceof ARecursiflisteexpbisListeexpbis) {
            ARecursiflisteexpbisListeexpbis N = (ARecursiflisteexpbisListeexpbis) node;
            return new SaLExp(buildExp(N.getExp()), buildListeExpBis(N.getListeexpbis()));
        }

        if (node instanceof AFinallisteexpbisListeexpbis) {
            return null;
        }

        return null;
    }
}

