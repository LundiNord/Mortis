import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
C.N n=new C.N(); n.inc(); C.N.t++;
        if(C.N.t==2){
            System.out.println("MARK1");
        }
        if(n.k==1){
            System.out.println("MARK2");
        }

    }
}
class C{ static class N{ static int t; int k; void inc(){ k++; t++; } } }