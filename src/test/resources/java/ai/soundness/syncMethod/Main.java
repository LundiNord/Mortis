import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
C c=new C(); synchronized(c){ c.inc(); }
        if(c.n==1){
            System.out.println("MARK1");
        }

    }
}
class C{ int n; synchronized void inc(){ n++; } }