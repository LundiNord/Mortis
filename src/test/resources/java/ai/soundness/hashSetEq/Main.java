import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
Set<P> s=new HashSet<>(); s.add(new P(1)); s.add(new P(1));
        if(s.size()==1){
            System.out.println("MARK1");
        }
        if(P.n>0){
            System.out.println("MARK2");
        }

    }
}
class P{ static int n; int x; P(int x){ this.x=x; } public int hashCode(){ n++; return x; } public boolean equals(Object o){ return o instanceof P p && p.x==x; } }