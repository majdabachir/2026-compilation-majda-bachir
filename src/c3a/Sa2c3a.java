package c3a;
import ts.*;
import sa.*;

public class Sa2c3a extends SaDepthFirstVisitor <C3aOperand> {
    private C3a c3a;
    int indentation;
    public C3a getC3a(){return this.c3a;}

    public Sa2c3a(SaNode root, Ts tableGlobale){
	c3a = new C3a();
	C3aTemp result = c3a.newTemp();
	C3aFunction fct = new C3aFunction(tableGlobale.getFct("main"));
	c3a.ajouteInst(new C3aInstCall(fct, result, ""));
	c3a.ajouteInst(new C3aInstStop(result, ""));
	indentation = 0;
    }

    public void defaultIn(SaNode node)
    {
    }

    public void defaultOut(SaNode node)
    {
    }

    // Déclaration de fonction : fbegin + corps + fend
    public C3aOperand visit(SaDecFonc node) throws Exception
    {
	c3a.ajouteInst(new C3aInstFBegin(node.tsItem, ""));
	if (node.getCorps() != null)
	    node.getCorps().accept(this);
	c3a.ajouteInst(new C3aInstFEnd(""));
	return null;
    }

    // EXP -> entier
    public C3aOperand visit(SaExpInt node) throws Exception
    {
	return new C3aConstant(node.getVal());
    }

    // EXP -> vrai
    public C3aOperand visit(SaExpVrai node) throws Exception
    {
	return c3a.True;
    }

    // EXP -> faux
    public C3aOperand visit(SaExpFaux node) throws Exception
    {
	return c3a.False;
    }

    // EXP -> VAR
    public C3aOperand visit(SaExpVar node) throws Exception
    {
	return node.getVar().accept(this);
    }

    // VAR -> simple id
    public C3aOperand visit(SaVarSimple node) throws Exception
    {
	return new C3aVar(node.tsItem, null);
    }

    // VAR -> indicee id EXP
    public C3aOperand visit(SaVarIndicee node) throws Exception
    {
	C3aOperand index = node.getIndice().accept(this);
	return new C3aVar(node.tsItem, index);
    }

    // EXP -> add EXP EXP  (déjà implémenté, conservé)
    public C3aOperand visit(SaExpAdd node) throws Exception
    {
	C3aOperand op1 = node.getOp1().accept(this);
	C3aOperand op2 = node.getOp2().accept(this);
	C3aOperand result = c3a.newTemp();
	c3a.ajouteInst(new C3aInstAdd(op1, op2, result, ""));
	return result;
    }

    // EXP -> sub EXP EXP
    public C3aOperand visit(SaExpSub node) throws Exception
    {
	C3aOperand op1 = node.getOp1().accept(this);
	C3aOperand op2 = node.getOp2().accept(this);
	C3aOperand result = c3a.newTemp();
	c3a.ajouteInst(new C3aInstSub(op1, op2, result, ""));
	return result;
    }

    // EXP -> mult EXP EXP
    public C3aOperand visit(SaExpMult node) throws Exception
    {
	C3aOperand op1 = node.getOp1().accept(this);
	C3aOperand op2 = node.getOp2().accept(this);
	C3aOperand result = c3a.newTemp();
	c3a.ajouteInst(new C3aInstMult(op1, op2, result, ""));
	return result;
    }

    // EXP -> div EXP EXP
    public C3aOperand visit(SaExpDiv node) throws Exception
    {
	C3aOperand op1 = node.getOp1().accept(this);
	C3aOperand op2 = node.getOp2().accept(this);
	C3aOperand result = c3a.newTemp();
	c3a.ajouteInst(new C3aInstDiv(op1, op2, result, ""));
	return result;
    }

    // EXP -> inf EXP EXP  =>  result = (op1 < op2)
    public C3aOperand visit(SaExpInf node) throws Exception
    {
	C3aOperand op1 = node.getOp1().accept(this);
	C3aOperand op2 = node.getOp2().accept(this);
	C3aTemp result = c3a.newTemp();
	C3aLabel labelVrai = c3a.newAutoLabel();
	C3aLabel labelFin  = c3a.newAutoLabel();
	c3a.ajouteInst(new C3aInstJumpIfLess(op1, op2, labelVrai, ""));
	c3a.ajouteInst(new C3aInstAffect(c3a.False, result, ""));
	c3a.ajouteInst(new C3aInstJump(labelFin, ""));
	c3a.addLabelToNextInst(labelVrai);
	c3a.ajouteInst(new C3aInstAffect(c3a.True, result, ""));
	c3a.addLabelToNextInst(labelFin);
	return result;
    }

    // EXP -> eq EXP EXP  =>  result = (op1 == op2)
    public C3aOperand visit(SaExpEqual node) throws Exception
    {
	C3aOperand op1 = node.getOp1().accept(this);
	C3aOperand op2 = node.getOp2().accept(this);
	C3aTemp result = c3a.newTemp();
	C3aLabel labelVrai = c3a.newAutoLabel();
	C3aLabel labelFin  = c3a.newAutoLabel();
	c3a.ajouteInst(new C3aInstJumpIfEqual(op1, op2, labelVrai, ""));
	c3a.ajouteInst(new C3aInstAffect(c3a.False, result, ""));
	c3a.ajouteInst(new C3aInstJump(labelFin, ""));
	c3a.addLabelToNextInst(labelVrai);
	c3a.ajouteInst(new C3aInstAffect(c3a.True, result, ""));
	c3a.addLabelToNextInst(labelFin);
	return result;
    }

    // EXP -> and EXP EXP  (court-circuit)
    public C3aOperand visit(SaExpAnd node) throws Exception
    {
	C3aOperand op1 = node.getOp1().accept(this);
	C3aTemp result = c3a.newTemp();
	C3aLabel labelFaux = c3a.newAutoLabel();
	C3aLabel labelFin  = c3a.newAutoLabel();
	// si op1 est faux, court-circuit
	c3a.ajouteInst(new C3aInstJumpIfEqual(op1, c3a.False, labelFaux, ""));
	C3aOperand op2 = node.getOp2().accept(this);
	c3a.ajouteInst(new C3aInstJumpIfEqual(op2, c3a.False, labelFaux, ""));
	c3a.ajouteInst(new C3aInstAffect(c3a.True, result, ""));
	c3a.ajouteInst(new C3aInstJump(labelFin, ""));
	c3a.addLabelToNextInst(labelFaux);
	c3a.ajouteInst(new C3aInstAffect(c3a.False, result, ""));
	c3a.addLabelToNextInst(labelFin);
	return result;
    }

    // EXP -> or EXP EXP  (court-circuit)
    public C3aOperand visit(SaExpOr node) throws Exception
    {
	C3aOperand op1 = node.getOp1().accept(this);
	C3aTemp result = c3a.newTemp();
	C3aLabel labelVrai = c3a.newAutoLabel();
	C3aLabel labelFin  = c3a.newAutoLabel();
	// si op1 est vrai, court-circuit
	c3a.ajouteInst(new C3aInstJumpIfEqual(op1, c3a.True, labelVrai, ""));
	C3aOperand op2 = node.getOp2().accept(this);
	c3a.ajouteInst(new C3aInstJumpIfEqual(op2, c3a.True, labelVrai, ""));
	c3a.ajouteInst(new C3aInstAffect(c3a.False, result, ""));
	c3a.ajouteInst(new C3aInstJump(labelFin, ""));
	c3a.addLabelToNextInst(labelVrai);
	c3a.ajouteInst(new C3aInstAffect(c3a.True, result, ""));
	c3a.addLabelToNextInst(labelFin);
	return result;
    }

    // EXP -> not EXP
    public C3aOperand visit(SaExpNot node) throws Exception
    {
	C3aOperand op1 = node.getOp1().accept(this);
	C3aTemp result = c3a.newTemp();
	C3aLabel labelVrai = c3a.newAutoLabel();
	C3aLabel labelFin  = c3a.newAutoLabel();
	// si op1 == vrai, le résultat est faux
	c3a.ajouteInst(new C3aInstJumpIfEqual(op1, c3a.True, labelVrai, ""));
	c3a.ajouteInst(new C3aInstAffect(c3a.True, result, ""));
	c3a.ajouteInst(new C3aInstJump(labelFin, ""));
	c3a.addLabelToNextInst(labelVrai);
	c3a.ajouteInst(new C3aInstAffect(c3a.False, result, ""));
	c3a.addLabelToNextInst(labelFin);
	return result;
    }

    // EXP -> lire
    public C3aOperand visit(SaExpLire node) throws Exception
    {
	C3aTemp result = c3a.newTemp();
	c3a.ajouteInst(new C3aInstRead(result, ""));
	return result;
    }

    // INST -> ecr EXP
    public C3aOperand visit(SaInstEcriture node) throws Exception
    {
	C3aOperand op = node.getArg().accept(this);
	c3a.ajouteInst(new C3aInstWrite(op, ""));
	return null;
    }

    // INST -> aff VAR EXP
    public C3aOperand visit(SaInstAffect node) throws Exception
    {
	C3aOperand rhs = node.getRhs().accept(this);
	C3aOperand lhs = node.getLhs().accept(this);
	c3a.ajouteInst(new C3aInstAffect(rhs, lhs, ""));
	return null;
    }

    // INST -> ret EXP
    public C3aOperand visit(SaInstRetour node) throws Exception
    {
	C3aOperand val = node.getVal().accept(this);
	c3a.ajouteInst(new C3aInstReturn(val, ""));
	return null;
    }

    // INST -> si EXP INST INST
    public C3aOperand visit(SaInstSi node) throws Exception
    {
	C3aOperand test = node.getTest().accept(this);
	C3aLabel labelSinon = c3a.newAutoLabel();
	c3a.ajouteInst(new C3aInstJumpIfEqual(test, c3a.False, labelSinon, ""));
	if (node.getAlors() != null)
	    node.getAlors().accept(this);
	if (node.getSinon() != null) {
	    C3aLabel labelFin = c3a.newAutoLabel();
	    c3a.ajouteInst(new C3aInstJump(labelFin, ""));
	    c3a.addLabelToNextInst(labelSinon);
	    node.getSinon().accept(this);
	    c3a.addLabelToNextInst(labelFin);
	} else {
	    c3a.addLabelToNextInst(labelSinon);
	}
	return null;
    }

    // INST -> tq EXP INST
    public C3aOperand visit(SaInstTantQue node) throws Exception
    {
	C3aLabel labelDebut = c3a.newAutoLabel();
	C3aLabel labelFin   = c3a.newAutoLabel();
	c3a.addLabelToNextInst(labelDebut);
	C3aOperand test = node.getTest().accept(this);
	c3a.ajouteInst(new C3aInstJumpIfEqual(test, c3a.False, labelFin, ""));
	if (node.getFaire() != null)
	    node.getFaire().accept(this);
	c3a.ajouteInst(new C3aInstJump(labelDebut, ""));
	c3a.addLabelToNextInst(labelFin);
	return null;
    }

    // APP -> id LEXP  (utilisé comme instruction)
    public C3aOperand visit(SaAppel node) throws Exception
    {
	SaLExp args = node.getArguments();
	while (args != null) {
	    C3aOperand arg = args.getTete().accept(this);
	    c3a.ajouteInst(new C3aInstParam(arg, ""));
	    args = args.getQueue();
	}
	C3aTemp result = c3a.newTemp();
	C3aFunction fct = new C3aFunction(node.tsItem);
	c3a.ajouteInst(new C3aInstCall(fct, result, ""));
	return result;
    }

    // EXP -> APP  (utilisé comme expression)
    public C3aOperand visit(SaExpAppel node) throws Exception
    {
	return node.getVal().accept(this);
    }
}
