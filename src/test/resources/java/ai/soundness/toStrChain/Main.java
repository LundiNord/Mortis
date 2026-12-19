import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
List<P> l=List.of(new P()); String s=l+"";
        if(P.n==1){
            System.out.println("MARK1");
        }
        if(s.equals("[p]")){
            System.out.println("MARK2");
        }

    }
}
class P{ static int n; public String toString(){ n++; return "p"; } }