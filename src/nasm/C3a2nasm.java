package nasm;
import java.util.*;
import ts.*;
import c3a.*;

// Traduit chaque instruction C3A en une ou plusieurs instructions NASM (pré-assembleur)
public class C3a2nasm implements C3aVisitor <NasmOperand> {
    private C3a c3a;
    private Nasm nasm;
    private Ts tableGlobale;
    private TsItemFct currentFct; // fonction en cours de traduction
    private NasmRegister esp;
    private NasmRegister ebp;

    public C3a2nasm(C3a c3a, Ts tableGlobale){
	this.c3a = c3a;
	nasm = new Nasm(tableGlobale);
	// On synchronise le compteur pour éviter les conflits de numéros de registres
	nasm.setTempCounter(c3a.getTempCounter());
	this.tableGlobale = tableGlobale;
	this.currentFct = null;
	// esp et ebp ne passent pas par l'allocateur, on les colorie directement
	esp = new NasmRegister(-1);
	esp.colorRegister(Nasm.REG_ESP);
	ebp = new NasmRegister(-1);
	ebp.colorRegister(Nasm.REG_EBP);
    }

    public Nasm getNasm(){return nasm;}

    // Traduit l'étiquette d'une instruction C3A en NasmLabel, ou null si absente
    public NasmOperand getLabelFromC3aInst(C3aInst inst){
	return (inst.label != null) ? inst.label.accept(this) : null;
    }

    // Parcourt toutes les instructions C3A et les traduit une par une
    public NasmOperand visit(C3a c3a){
	for (C3aInst inst : c3a.listeInst)
	    inst.accept(this);
	return null;
    }

    // -------------------------------------------------------
    // Traduction des opérandes C3A → opérandes NASM
    // -------------------------------------------------------

    // Constante entière → NasmConstant
    public NasmOperand visit(C3aConstant oper){
	return new NasmConstant(oper.val);
    }

    // Constante booléenne → 1 ou 0
    public NasmOperand visit(C3aBooleanConstant oper){
	return new NasmConstant(oper.val ? 1 : 0);
    }

    // Temporaire @n → registre virtuel (sera alloué à un vrai registre plus tard)
    public NasmOperand visit(C3aTemp oper){
	return new NasmRegister(oper.num);
    }

    // Étiquette numérique → label "Ln" (ex: 3 → "L3")
    public NasmOperand visit(C3aLabel oper){
	return new NasmLabel("L" + oper.getNumber());
    }

    // Nom de fonction → label NASM avec le nom de la fonction
    public NasmOperand visit(C3aFunction oper){
	return new NasmLabel(oper.val.getIdentif());
    }

    // Variable → adresse mémoire selon sa portée et son type
    // - globale      : [nom]              (section .bss)
    // - paramètre    : [ebp + offset]     (au-dessus du cadre de pile)
    // - locale       : [ebp - offset]     (en-dessous du cadre de pile)
    // - tableau      : [base + indice * tailleElem]
    public NasmOperand visit(C3aVar oper){
	TsItemVar item = oper.item;
	int elemSize = item.type.taille();

	if (oper.index == null) {
	    if (item.portee == tableGlobale) {
		// Variable globale : accès direct par son nom
		return new NasmAddress(new NasmLabel(item.getIdentif()), NasmSize.DWORD);
	    } else if (item.isParam) {
		// Paramètre : [ebp + 4 + nbArgs*taille - adresse]
		// +4 car ebp+0=ancien ebp, ebp+4=adresse de retour, ebp+8=premier param
		int offset = 4 + currentFct.nbArgs * elemSize - item.adresse;
		return new NasmAddress(new NasmExpPlus(ebp, new NasmConstant(offset)), NasmSize.DWORD);
	    } else {
		// Variable locale : [ebp - (adresse + taille)]
		int offset = item.adresse + elemSize;
		return new NasmAddress(new NasmExpMinus(ebp, new NasmConstant(offset)), NasmSize.DWORD);
	    }
	} else {
	    // Tableau : on calcule l'adresse avec l'indice
	    NasmOperand idx = oper.index.accept(this);
	    if (item.portee == tableGlobale) {
		// Tableau global : [nom + indice * elemSize]
		return new NasmAddress(
		    new NasmExpPlus(
			new NasmLabel(item.getIdentif()),
			new NasmExpTimes((NasmExp) idx, new NasmConstant(elemSize))
		    ),
		    NasmSize.DWORD
		);
	    } else {
		// Tableau local : [ebp - baseOffset + indice * elemSize]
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

    // fbegin : début de fonction, convention d'appel cdecl
    // push ebp       ; sauvegarde l'ancien cadre
    // mov ebp, esp   ; nouveau cadre
    // sub esp, N     ; réserve l'espace pour les variables locales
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

    // fend : fin de fonction
    // mov esp, ebp   ; libère les variables locales
    // pop ebp        ; restaure l'ancien cadre
    // ret            ; retour à l'appelant
    public NasmOperand visit(C3aInstFEnd inst){
	NasmOperand label = getLabelFromC3aInst(inst);
	nasm.ajouteInst(new NasmMov(label, esp, ebp, "restore esp"));
	nasm.ajouteInst(new NasmPop(null, ebp, "restore ebp"));
	nasm.ajouteInst(new NasmRet(null, ""));
	currentFct = null;
	return null;
    }

    // stop : fin du programme via le syscall exit (Linux int 0x80)
    // mov eax, 1    ; numéro du syscall exit
    // mov ebx, val  ; code de retour
    // int 0x80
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

    // call : appel de fonction, la valeur de retour est dans eax (convention cdecl)
    // call fct
    // mov result, eax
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

    // param : passage d'argument avant un call (convention cdecl : push sur la pile)
    // push op
    public NasmOperand visit(C3aInstParam inst){
	NasmOperand label = getLabelFromC3aInst(inst);
	NasmOperand op = inst.op1.accept(this);
	nasm.ajouteInst(new NasmPush(label, op, ""));
	return null;
    }

    // ret : retour d'une fonction avec valeur, convention cdecl : résultat dans eax
    // mov eax, val
    public NasmOperand visit(C3aInstReturn inst){
	NasmOperand label = getLabelFromC3aInst(inst);
	NasmOperand val = inst.op1.accept(this);
	NasmRegister eax = nasm.newEaxRegister();
	nasm.ajouteInst(new NasmMov(label, eax, val, "return value"));
	return null;
    }

    // affectation : result = op1
    // mov result, op1
    public NasmOperand visit(C3aInstAffect inst){
	NasmOperand label  = getLabelFromC3aInst(inst);
	NasmOperand op1    = inst.op1.accept(this);
	NasmOperand result = inst.result.accept(this);
	nasm.ajouteInst(new NasmMov(label, result, op1, ""));
	return null;
    }

    // addition : result = op1 + op2
    // mov result, op1
    // add result, op2
    public NasmOperand visit(C3aInstAdd inst){
	NasmOperand label  = getLabelFromC3aInst(inst);
	NasmOperand op1    = inst.op1.accept(this);
	NasmOperand op2    = inst.op2.accept(this);
	NasmOperand result = inst.result.accept(this);
	nasm.ajouteInst(new NasmMov(label, result, op1, ""));
	nasm.ajouteInst(new NasmAdd(null, result, op2, ""));
	return null;
    }

    // soustraction : result = op1 - op2
    // mov result, op1
    // sub result, op2
    public NasmOperand visit(C3aInstSub inst){
	NasmOperand label  = getLabelFromC3aInst(inst);
	NasmOperand op1    = inst.op1.accept(this);
	NasmOperand op2    = inst.op2.accept(this);
	NasmOperand result = inst.result.accept(this);
	nasm.ajouteInst(new NasmMov(label, result, op1, ""));
	nasm.ajouteInst(new NasmSub(null, result, op2, ""));
	return null;
    }

    // multiplication : result = op1 * op2
    // mov result, op1
    // imul result, op2
    public NasmOperand visit(C3aInstMult inst){
	NasmOperand label  = getLabelFromC3aInst(inst);
	NasmOperand op1    = inst.op1.accept(this);
	NasmOperand op2    = inst.op2.accept(this);
	NasmOperand result = inst.result.accept(this);
	nasm.ajouteInst(new NasmMov(label, result, op1, ""));
	nasm.ajouteInst(new NasmMul(null, result, op2, ""));
	return null;
    }

    // division entière : result = op1 / op2
    // idiv ne peut pas prendre une constante directe, le diviseur passe par un registre
    // mov eax, op1
    // xor edx, edx      ; edx = 0
    // mov tmpDiv, op2   ; diviseur dans un registre
    // idiv tmpDiv        ; quotient → eax, reste → edx
    // mov result, eax
    public NasmOperand visit(C3aInstDiv inst){
	NasmOperand label    = getLabelFromC3aInst(inst);
	NasmOperand op1      = inst.op1.accept(this);
	NasmOperand op2      = inst.op2.accept(this);
	NasmOperand result   = inst.result.accept(this);
	NasmRegister eax     = nasm.newEaxRegister();
	NasmRegister edx     = nasm.newEdxRegister();
	NasmRegister tmpDiv  = nasm.newRegister(); // registre intermédiaire pour le diviseur
	nasm.ajouteInst(new NasmMov(label, eax, op1, ""));
	nasm.ajouteInst(new NasmXor(null, edx, edx, "clear edx"));
	nasm.ajouteInst(new NasmMov(null, tmpDiv, op2, "divisor in register"));
	nasm.ajouteInst(new NasmDiv(null, tmpDiv, ""));
	nasm.ajouteInst(new NasmMov(null, result, eax, "quotient"));
	return null;
    }

    // saut si égalité : if op1 == op2 goto dest
    // cmp op1, op2
    // je dest
    public NasmOperand visit(C3aInstJumpIfEqual inst){
	NasmOperand label = getLabelFromC3aInst(inst);
	NasmOperand op1   = inst.op1.accept(this);
	NasmOperand op2   = inst.op2.accept(this);
	NasmOperand dest  = inst.result.accept(this);
	nasm.ajouteInst(new NasmCmp(label, op1, op2, ""));
	nasm.ajouteInst(new NasmJe(null, dest, ""));
	return null;
    }

    // saut si inégalité : if op1 != op2 goto dest
    // cmp op1, op2
    // jne dest
    public NasmOperand visit(C3aInstJumpIfNotEqual inst){
	NasmOperand label = getLabelFromC3aInst(inst);
	NasmOperand op1   = inst.op1.accept(this);
	NasmOperand op2   = inst.op2.accept(this);
	NasmOperand dest  = inst.result.accept(this);
	nasm.ajouteInst(new NasmCmp(label, op1, op2, ""));
	nasm.ajouteInst(new NasmJne(null, dest, ""));
	return null;
    }

    // saut si inférieur : if op1 < op2 goto dest
    // cmp op1, op2
    // jl dest
    public NasmOperand visit(C3aInstJumpIfLess inst){
	NasmOperand label = getLabelFromC3aInst(inst);
	NasmOperand op1   = inst.op1.accept(this);
	NasmOperand op2   = inst.op2.accept(this);
	NasmOperand dest  = inst.result.accept(this);
	nasm.ajouteInst(new NasmCmp(label, op1, op2, ""));
	nasm.ajouteInst(new NasmJl(null, dest, ""));
	return null;
    }

    // saut direct : goto dest
    // jmp dest
    public NasmOperand visit(C3aInstJump inst){
	NasmOperand label = getLabelFromC3aInst(inst);
	NasmOperand dest  = inst.result.accept(this);
	nasm.ajouteInst(new NasmJmp(label, dest, ""));
	return null;
    }

    // écriture : affiche un entier suivi d'un saut de ligne via io.asm
    // mov eax, op
    // call iprintLF
    public NasmOperand visit(C3aInstWrite inst){
	NasmOperand label = getLabelFromC3aInst(inst);
	NasmOperand op    = inst.op1.accept(this);
	NasmRegister eax  = nasm.newEaxRegister();
	nasm.ajouteInst(new NasmMov(label, eax, op, ""));
	nasm.ajouteInst(new NasmCall(null, new NasmLabel("iprintLF"), ""));
	return null;
    }

    // lecture : lit une ligne depuis stdin et la convertit en entier via io.asm
    // mov eax, sinput   ; adresse du buffer
    // call readline     ; lit la chaîne
    // mov eax, sinput   ; rechargement nécessaire pour atoi
    // call atoi         ; convertit la chaîne en entier → eax
    // mov result, eax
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

    // Cas non traité
    public NasmOperand visit(C3aInst inst){return null;}
}
