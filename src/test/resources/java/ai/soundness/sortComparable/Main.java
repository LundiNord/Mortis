import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
P[] l={new P(3),new P(1)}; Arrays.sort(l);
        if(l[0].x==1){
            System.out.println("MARK1");
        }
        if(P.n>0){
            System.out.println("MARK2");
        }

    }
}
class P implements Comparable<P>{ static int n; int x; P(int x){ this.x=x; } public int compareTo(P o){ n++; return x-o.x; } }