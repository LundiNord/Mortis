import java.util.*;
import java.util.function.*;
public class Main {
static int d,max; static void f(int n){ d++; max=Math.max(max,d); if(n>0) f(n-1); d--; }
    public static void main(String[] args) throws Exception {
f(3);
        if(d==0){
            System.out.println("MARK1");
        }
        if(max==4){
            System.out.println("MARK2");
        }

    }
}
