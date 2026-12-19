import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
var l=new ArrayList<P>(); var p=new P(); l.add(p); for(var x:l) x.v=3;
        if(p.v==3){
            System.out.println("MARK1");
        }

    }
}
class P{ int v; }