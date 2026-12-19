import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
Map<String,Acc> b=new HashMap<>(); b.put("a",new Acc(10)); b.put("b",new Acc(0)); Acc.move(b.get("a"),b.get("b"),4); boolean ok=true; try { Acc.move(b.get("a"),b.get("b"),40); } catch(IllegalArgumentException e){ ok=false; }
        if(b.get("b").m==4){
            System.out.println("MARK1");
        }
        if(!ok){
            System.out.println("MARK2");
        }
        if(b.get("a").m==6){
            System.out.println("MARK3");
        }

    }
}
class Acc{ int m; Acc(int m){ this.m=m; } static void move(Acc a,Acc b,int x){ if(a.m<x) throw new IllegalArgumentException(); a.m-=x; b.m+=x; } }