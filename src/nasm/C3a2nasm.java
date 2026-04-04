package nasm;
import java.util.*;
import ts.*;
import c3a.*;

public class C3a2nasm implements C3aVisitor <NasmOperand> {
    private C3a c3a;
    private Nasm nasm;
    private Ts tableGlobale;
    private TsItemFct currentFct;
    private NasmRegister esp;
    private NasmRegister ebp;

    public C3a2nasm(C3a c3a, Ts tableGlobale){
	this.c3a = c3a;
	nasm = new Nasm(tableGlobale);
	nasm.setTempCounter(c3a.getTempCounter());
	this.tableGlobale = tableGlobale;
	this.currentFct = null;
	esp = new NasmRegister(-1);
	esp.colorRegister(Nasm.REG_ESP);
	ebp = new NasmRegister(-1);
	ebp.colorRegister(Nasm.REG_EBP);
    }

    public Nasm getNasm(){return nasm;}

    public NasmOperand getLabelFromC3aInst(C3aInst inst){
	return (inst.label != null) ? inst.label.accept(this) : null;
    }

    // -------------------------------------------------------
    // Visite de la liste d'instructions C3A
    // -------------------------------------------------------
    public NasmOperand visit(C3a c3a){
	for (C3aInst inst : c3a.listeInst)
	    inst.accept(this);
	return null;
    }

    // -------------------------------------------------------
    // Traduction des opérandes C3A → NASM
    // -------------------------------------------------------

    public NasmOperand visit(C3aConstant oper){
	return new NasmConstant(oper.val);
    }

    public NasmOperand visit(C3aBooleanConstant oper){
	return new NasmConstant(oper.val ? 1 : 0);
    }

    public NasmOperand visit(C3aTemp oper){
	return new NasmRegister(oper.num);
    }

    public NasmOperand visit(C3aLabel oper){
	return new NasmLabel("L" + oper.getNumber());
    }

    public NasmOperand visit(C3aFunction oper){
	return new NasmLabel(oper.val.getIdentif());
    }

    // Variable : globale → [nom], locale → [ebp-offset], param → [ebp+offset]
    public NasmOperand visit(C3aVar oper){
	TsItemVar item = oper.item;
	int elemSize = item.type.taille();

	if (oper.index == null) {
	    if (item.portee == tableGlobale) {
		return new NasmAddress(new NasmLabel(item.getIdentif()), NasmSize.DWORD);
	    } else if (item.isParam) {
		// [ebp + 4 + nbArgs*elemSize - adresse]
		int offset = 4 + currentFct.nbArgs * elemSize - item.adresse;
		return new NasmAddress(new NasmExpPlus(ebp, new NasmConstant(offset)), NasmSize.DWORD);
	    } else {
		// [ebp - (adresse + elemSize)]
		int offset = item.adresse + elemSize;
		return new NasmAddress(new NasmExpMinus(ebp, new NasmConstant(offset)), NasmSize.DWORD);
	    }
	} else {
	    // Tableau : [base + indice * elemSize]
	    NasmOperand idx = oper.index.accept(this);
	    if (item.portee == tableGlobale) {
		return new NasmAddress(
		    new NasmExpPlus(
			new NasmLabel(item.getIdentif()),
			new NasmExpTimes((NasmExp) idx, new NasmConstant(elemSize))
		    ),
		    NasmSize.DWORD
		);
	    } else {
		// Tableau local : [ebp - (adresse + taille*elemSize) + indice*elemSize]
		int baseOffset = item.adresse + item.taille * elemSize;
		return new NasmAddress(
		    new NasmExpPlus(
			new NasmExpMinus(ebp, new NasmConstant(baseOffset)),
			new NasmExpTimes((NasmExp) idx, new NasmConstant(elemSize))
		    ),
		    NasmSize.DWORD
		);
	    }
	}
    }

    // -------------------------------------------------------
    // Traduction des instructions C3A → séquences NASM
    // -------------------------------------------------------

    // fbegin : push ebp / mov ebp esp / sub esp localSize
    public NasmOperand visit(C3aInstFBegin inst){
	currentFct = inst.val;
	NasmLabel fctLabel = new NasmLabel(inst.val.getIdentif());
	int localSize = (inst.val.table != null) ? inst.val.table.getAdrVarCourante() : 0;
	nasm.ajouteInst(new NasmPush(fctLabel, ebp, "save ebp"));
	nasm.ajouteInst(new NasmMov(null, ebp, esp, "ebp = esp"));
	if (localSize > 0)
	    nasm.ajouteInst(new NasmSub(null, esp, new NasmConstant(localSize), "reserve locals"));
	return null;
    }

    // fend : mov esp ebp / pop ebp / ret
    public NasmOperand visit(C3aInstFEnd inst){
	NasmOperand label = getLabelFromC3aInst(inst);
	nasm.ajouteInst(new NasmMov(label, esp, ebp, "restore esp"));
	nasm.ajouteInst(new NasmPop(null, ebp, "restore ebp"));
	nasm.ajouteInst(new NasmRet(null, ""));
	currentFct = null;
	return null;
    }

    // stop : mov eax 1 / mov ebx retVal / int 0x80
    public NasmOperand visit(C3aInstStop inst){
	NasmOperand label = getLabelFromC3aInst(inst);
	NasmRegister eax = nasm.newEaxRegister();
	NasmRegister ebx = nasm.newEbxRegister();
	nasm.ajouteInst(new NasmMov(label, eax, new NasmConstant(1), "sys_exit"));
	if (inst.returnValue != null)
	    nasm.ajouteInst(new NasmMov(null, ebx, inst.returnValue.accept(this), "exit code"));
	else
	    nasm.ajouteInst(new NasmMov(null, ebx, new NasmConstant(0), "exit code"));
	nasm.ajouteInst(new NasmInt(null, ""));
	return null;
    }

    // call fct / mov result eax
    public NasmOperand visit(C3aInstCall inst){
	NasmOperand label = getLabelFromC3aInst(inst);
	NasmOperand fctLabel = inst.op1.accept(this);
	nasm.ajouteInst(new NasmCall(label, fctLabel, ""));
	if (inst.result != null) {
	    NasmRegister eax = nasm.newEaxRegister();
	    NasmOperand result = inst.result.accept(this);
	    nasm.ajouteInst(new NasmMov(null, result, eax, "retrieve return value"));
	}
	return null;
    }

    // param : push op
    public NasmOperand visit(C3aInstParam inst){
	NasmOperand label = getLabelFromC3aInst(inst);
	NasmOperand op = inst.op1.accept(this);
	nasm.ajouteInst(new NasmPush(label, op, ""));
	return null;
    }

    // ret : mov eax val
    public NasmOperand visit(C3aInstReturn inst){
	NasmOperand label = getLabelFromC3aInst(inst);
	NasmOperand val = inst.op1.accept(this);
	NasmRegister eax = nasm.newEaxRegister();
	nasm.ajouteInst(new NasmMov(label, eax, val, "return value"));
	return null;
    }

    // affect : mov result op1
    public NasmOperand visit(C3aInstAffect inst){
	NasmOperand label = getLabelFromC3aInst(inst);
	NasmOperand op1   = inst.op1.accept(this);
	NasmOperand result = inst.result.accept(this);
	nasm.ajouteInst(new NasmMov(label, result, op1, ""));
	return null;
    }

    // add : mov result op1 / add result op2
    public NasmOperand visit(C3aInstAdd inst){
	NasmOperand label  = getLabelFromC3aInst(inst);
	NasmOperand op1    = inst.op1.accept(this);
	NasmOperand op2    = inst.op2.accept(this);
	NasmOperand result = inst.result.accept(this);
	nasm.ajouteInst(new NasmMov(label, result, op1, ""));
	nasm.ajouteInst(new NasmAdd(null, result, op2, ""));
	return null;
    }

    // sub : mov result op1 / sub result op2
    public NasmOperand visit(C3aInstSub inst){
	NasmOperand label  = getLabelFromC3aInst(inst);
	NasmOperand op1    = inst.op1.accept(this);
	NasmOperand op2    = inst.op2.accept(this);
	NasmOperand result = inst.result.accept(this);
	nasm.ajouteInst(new NasmMov(label, result, op1, ""));
	nasm.ajouteInst(new NasmSub(null, result, op2, ""));
	return null;
    }

    // mult : mov result op1 / imul result op2
    public NasmOperand visit(C3aInstMult inst){
	NasmOperand label  = getLabelFromC3aInst(inst);
	NasmOperand op1    = inst.op1.accept(this);
	NasmOperand op2    = inst.op2.accept(this);
	NasmOperand result = inst.result.accept(this);
	nasm.ajouteInst(new NasmMov(label, result, op1, ""));
	nasm.ajouteInst(new NasmMul(null, result, op2, ""));
	return null;
    }

    // div : mov eax op1 / xor edx edx / idiv op2 / mov result eax
    public NasmOperand visit(C3aInstDiv inst){
	NasmOperand label  = getLabelFromC3aInst(inst);
	NasmOperand op1    = inst.op1.accept(this);
	NasmOperand op2    = inst.op2.accept(this);
	NasmOperand result = inst.result.accept(this);
	NasmRegister eax   = nasm.newEaxRegister();
	NasmRegister edx   = nasm.newEdxRegister();
	nasm.ajouteInst(new NasmMov(label, eax, op1, ""));
	nasm.ajouteInst(new NasmXor(null, edx, edx, "clear edx"));
	nasm.ajouteInst(new NasmDiv(null, op2, ""));
	nasm.ajouteInst(new NasmMov(null, result, eax, "quotient"));
	return null;
    }

    // if op1 == op2 goto dest : cmp op1 op2 / je dest
    public NasmOperand visit(C3aInstJumpIfEqual inst){
	NasmOperand label = getLabelFromC3aInst(inst);
	NasmOperand op1   = inst.op1.accept(this);
	NasmOperand op2   = inst.op2.accept(this);
	NasmOperand dest  = inst.result.accept(this);
	nasm.ajouteInst(new NasmCmp(label, op1, op2, ""));
	nasm.ajouteInst(new NasmJe(null, dest, ""));
	return null;
    }

    // if op1 != op2 goto dest : cmp op1 op2 / jne dest
    public NasmOperand visit(C3aInstJumpIfNotEqual inst){
	NasmOperand label = getLabelFromC3aInst(inst);
	NasmOperand op1   = inst.op1.accept(this);
	NasmOperand op2   = inst.op2.accept(this);
	NasmOperand dest  = inst.result.accept(this);
	nasm.ajouteInst(new NasmCmp(label, op1, op2, ""));
	nasm.ajouteInst(new NasmJne(null, dest, ""));
	return null;
    }

    // if op1 < op2 goto dest : cmp op1 op2 / jl dest
    public NasmOperand visit(C3aInstJumpIfLess inst){
	NasmOperand label = getLabelFromC3aInst(inst);
	NasmOperand op1   = inst.op1.accept(this);
	NasmOperand op2   = inst.op2.accept(this);
	NasmOperand dest  = inst.result.accept(this);
	nasm.ajouteInst(new NasmCmp(label, op1, op2, ""));
	nasm.ajouteInst(new NasmJl(null, dest, ""));
	return null;
    }

    // goto dest : jmp dest
    public NasmOperand visit(C3aInstJump inst){
	NasmOperand label = getLabelFromC3aInst(inst);
	NasmOperand dest  = inst.result.accept(this);
	nasm.ajouteInst(new NasmJmp(label, dest, ""));
	return null;
    }

    // write op : mov eax op / call iprintLF
    public NasmOperand visit(C3aInstWrite inst){
	NasmOperand label = getLabelFromC3aInst(inst);
	NasmOperand op    = inst.op1.accept(this);
	NasmRegister eax  = nasm.newEaxRegister();
	nasm.ajouteInst(new NasmMov(label, eax, op, ""));
	nasm.ajouteInst(new NasmCall(null, new NasmLabel("iprintLF"), ""));
	return null;
    }

    // read : mov eax sinput / call readline / mov eax sinput / call atoi / mov result eax
    public NasmOperand visit(C3aInstRead inst){
	NasmOperand label  = getLabelFromC3aInst(inst);
	NasmOperand result = inst.result.accept(this);
	NasmRegister eax   = nasm.newEaxRegister();
	nasm.ajouteInst(new NasmMov(label, eax, new NasmLabel("sinput"), "addr of input buffer"));
	nasm.ajouteInst(new NasmCall(null, new NasmLabel("readline"), ""));
	nasm.ajouteInst(new NasmMov(null, eax, new NasmLabel("sinput"), "addr of input buffer"));
	nasm.ajouteInst(new NasmCall(null, new NasmLabel("atoi"), ""));
	nasm.ajouteInst(new NasmMov(null, result, eax, "read result"));
	return null;
    }

    public NasmOperand visit(C3aInst inst){return null;}
}
