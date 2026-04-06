package fg;
import util.graph.*;
import nasm.*;
import util.intset.*;
import java.io.*;
import java.util.*;

public class FgSolution{
    int iterNum = 0;
    public Nasm nasm;
    Fg fg;
    public Map< NasmInst, IntSet> use;
    public Map< NasmInst, IntSet> def;
    public Map< NasmInst, IntSet> in;
    public Map< NasmInst, IntSet> out;
    
    public FgSolution(Nasm nasm, Fg fg){
	this.nasm = nasm;
	this.fg = fg;
	this.use = new HashMap< NasmInst, IntSet>();
	this.def = new HashMap< NasmInst, IntSet>();
	this.in =  new HashMap< NasmInst, IntSet>();
	this.out = new HashMap< NasmInst, IntSet>();
	computeUseDef();
	computeInOut();
    }

    // pour chaque registre général dans l'opérande, on l'ajoute à l'ensemble
    private void addRegs(NasmOperand op, IntSet set) {
	if (op instanceof NasmRegister) {
	    NasmRegister r = (NasmRegister) op;
	    // on ne prend que les registres généraux (pas esp/ebp)
	    if (r.isGeneralRegister()) set.add(r.val);
	} else if (op instanceof NasmAddress) {
	    // si c'est une adresse mémoire, on regarde les registres dedans (ex: [ebp-4])
	    for (NasmRegister r : ((NasmAddress) op).val.getRegisters())
		if (r.isGeneralRegister()) set.add(r.val);
	}
    }

    // calcule use et def pour chaque instruction selon les flags destUse/destDef/srcUse/srcDef
    private void computeUseDef() {
	int size = nasm.getTempCounter();
	for (NasmInst inst : nasm.sectionText) {
	    IntSet u = new IntSet(size);
	    IntSet d = new IntSet(size);
	    // destination : lue ou écrite selon les flags
	    if (inst.destUse && inst.destination != null) addRegs(inst.destination, u);
	    if (inst.destDef && inst.destination != null) addRegs(inst.destination, d);
	    // source : en général lue
	    if (inst.srcUse  && inst.source      != null) addRegs(inst.source,      u);
	    if (inst.srcDef  && inst.source      != null) addRegs(inst.source,      d);
	    use.put(inst, u);
	    def.put(inst, d);
	}
    }
    
    // calcul itératif de in et out jusqu'à ce que rien ne change (point fixe)
    private void computeInOut() {
	int size = nasm.getTempCounter();
	// on part de tout vide
	for (NasmInst inst : nasm.sectionText) {
	    in.put(inst,  new IntSet(size));
	    out.put(inst, new IntSet(size));
	}
	boolean changed = true;
	while (changed) {
	    iterNum++;
	    changed = false;
	    for (NasmInst inst : nasm.sectionText) {
		Node n = fg.inst2Node.get(inst);
		// out[n] = union des in de tous les successeurs dans le graphe de flot
		IntSet newOut = new IntSet(size);
		for (NodeList q = n.succ(); q != null; q = q.tail)
		    newOut.union(in.get(fg.node2Inst.get(q.head)));
		// in[n] = use[n] ∪ (out[n] - def[n])
		IntSet newIn = newOut.copy().minus(def.get(inst)).union(use.get(inst));
		if (!newIn.equal(in.get(inst)) || !newOut.equal(out.get(inst)))
		    changed = true;
		in.put(inst,  newIn);
		out.put(inst, newOut);
	    }
	}
    }

    public void affiche(String baseFileName){
	String fileName;
	PrintStream out = System.out;

	if (baseFileName != null){
	    try {
		baseFileName = baseFileName;
		fileName = baseFileName + ".fgs";
		out = new PrintStream(fileName);
	    }
	    
	    catch (IOException e) {
		System.err.println("Error: " + e.getMessage());
	    }
	}
	
	out.println("iter num = " + iterNum);
	for(NasmInst nasmInst : this.nasm.sectionText){
	    out.println("use = "+ this.use.get(nasmInst) + " def = "+ this.def.get(nasmInst) + "\tin = " + this.in.get(nasmInst) + "\t \tout = " + this.out.get(nasmInst) + "\t \t" + nasmInst);
	}
	
    }

}
