import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
P p=new P(); Function<P,Integer> f=P::get;
        if(f.apply(p)==5){
            System.out.println("MARK1");
        }

    }
}
class P{ int x=5; int get(){ return x; } }