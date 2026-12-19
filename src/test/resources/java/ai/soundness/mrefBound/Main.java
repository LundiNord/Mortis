import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
P p=new P(); Runnable r=p::inc; r.run(); r.run();
        if(p.x==7){
            System.out.println("MARK1");
        }

    }
}
class P{ int x=5; void inc(){ x++; } }