import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
        if(E.n==0){
            System.out.println("MARK1");
        }
        if(E.A.k==5){
            System.out.println("MARK2");
        }

    }
}
enum E{ A,B; static int n; int k=5; }