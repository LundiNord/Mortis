import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
Supplier<P> s=P::new; P p=s.get(); p.x++;
        if(p.x==6){
            System.out.println("MARK1");
        }

    }
}
class P{ int x=5; }