import java.util.*;
import java.util.function.*;
public class Main {
static int calls; static Map<Integer,Long> m=new HashMap<>(); static long f(int n){ calls++; if(n<2) return n; if(m.containsKey(n)) return m.get(n); long v=f(n-1)+f(n-2); m.put(n,v); return v; }
    public static void main(String[] args) throws Exception {
long r=f(10);
        if(r==55){
            System.out.println("MARK1");
        }
        if(calls<30){
            System.out.println("MARK2");
        }

    }
}
