import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
System.out.printf("%s%n",new P());
        if(P.n==1){
            System.out.println("MARK1");
        }

    }
}
class P{ static int n; public String toString(){ n++; return "p"; } }