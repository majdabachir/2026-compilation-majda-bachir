package ig;

import fg.*;
import nasm.*;
import util.graph.*;
import util.intset.*;
import java.util.*;
import java.io.*;

public class Ig {
    public Graph graph;
    public FgSolution fgs;
    public int regNb;
    public Nasm nasm;
    public Node int2Node[];
    
    
    public Ig(FgSolution fgs){
	this.fgs = fgs;
 	this.graph = new Graph();
	this.nasm = fgs.nasm;
	this.regNb = this.nasm.getTempCounter();
	this.int2Node = new Node[regNb];
	this.build();
    }
    
    public void build(){
	construction();
    }

    // crée un sommet par registre fictif, puis ajoute les arêtes d'interférence
    public void construction(){
	for(int i = 0; i < regNb; i++)
	    int2Node[i] = graph.newNode();

	// deux registres vivants au même point s'interfèrent
	for(NasmInst inst : nasm.sectionText){
	    addInterferences(fgs.in.get(inst));
	    addInterferences(fgs.out.get(inst));
	}
    }

    // arête non orientée entre chaque paire de registres vivants ensemble
    private void addInterferences(IntSet set){
	for(int i = 0; i < set.getSize(); i++){
	    if(!set.isMember(i)) continue;
	    for(int j = i + 1; j < set.getSize(); j++){
		if(!set.isMember(j)) continue;
		graph.addNOEdge(int2Node[i], int2Node[j]);
	    }
	}
    }

    // retourne un tableau où phi[i] = couleur du registre i s'il est pré-coloré, sinon -1
    public int[] getPrecoloredTemporaries(){
	int[] phi = new int[regNb];
	Arrays.fill(phi, -1); // -1 = pas de couleur (NOCOLOR)
	for(NasmInst inst : nasm.sectionText){
	    fillColor(inst.destination, phi);
	    fillColor(inst.source, phi);
	}
	return phi;
    }

    private void fillColor(NasmOperand op, int[] phi){
	if(op instanceof NasmRegister){
	    NasmRegister r = (NasmRegister) op;
	    // pré-coloré = déjà affecté à eax/ebx/ecx/edx
	    if(r.isGeneralRegister() && r.color != Nasm.REG_UNK)
		phi[r.val] = r.color;
	}
    }

    // colorie le graphe et affecte les vrais registres aux registres fictifs
    public void allocateRegisters(){
	int[] phi = getPrecoloredTemporaries();
	// on a 4 registres généraux : eax, ebx, ecx, edx
	ColorGraph cg = new ColorGraph(graph, 4, phi);
	cg.color();
	// on parcourt les instructions et on affecte la couleur trouvée
	for(NasmInst inst : nasm.sectionText){
	    applyColor(inst.destination, cg.color);
	    applyColor(inst.source, cg.color);
	}
    }

    private void applyColor(NasmOperand op, int[] color){
	if(op instanceof NasmRegister){
	    NasmRegister r = (NasmRegister) op;
	    // on ne recolorie que les registres virtuels (pas encore affectés)
	    if(r.isGeneralRegister() && r.color == Nasm.REG_UNK)
		r.colorRegister(color[r.val]);
	}
    }

    public void affiche(String baseFileName){
	String fileName;
	PrintStream out = System.out;
	
	if (baseFileName != null){
	    try {
		baseFileName = baseFileName;
		fileName = baseFileName + ".ig";
		out = new PrintStream(fileName);
	    }
	    
	    catch (IOException e) {
		System.err.println("Error: " + e.getMessage());
	    }
	}
	
	for(int i = 0; i < regNb; i++){
	    Node n = this.int2Node[i];
	    out.print(n + " : ( ");
	    for(NodeList q=n.succ(); q!=null; q=q.tail) {
		out.print(q.head.toString());
		out.print(" ");
	    }
	    out.println(")");
	}
    }
}
	    
    

    
    
