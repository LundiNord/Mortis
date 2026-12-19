import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
var a=new java.util.concurrent.atomic.AtomicInteger(); a.incrementAndGet(); P p=new P(); var r=new java.util.concurrent.atomic.AtomicReference<P>(p); r.get().x=4;
        if(a.get()==1){
            System.out.println("MARK1");
        }
        if(p.x==4){
            System.out.println("MARK2");
        }

    }
}
class P{ int x; }