import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
List<P> l=new ArrayList<>(Collections.nCopies(2,new P())); l.get(0).x=3;
        if(l.get(1).x==3){
            System.out.println("MARK1");
        }

    }
}
class P{ int x; }