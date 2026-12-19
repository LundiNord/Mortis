import java.util.*;
import java.util.function.*;
public class Main {
static int n; static Consumer<Integer> c=x->{ n++; if(x>1) run(x-1); }; static void run(int x){ c.accept(x); }
    public static void main(String[] args) throws Exception {
n=0; run(3);
        if(n==3){
            System.out.println("MARK1");
        }

    }
}
