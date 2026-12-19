import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
P prev=new P(); for(int i=1;i<4;i++){ P p=new P(); p.v=prev.v+i; prev.v=-1; prev=p; }
        if(prev.v==6){
            System.out.println("MARK1");
        }

    }
}
class P{ int v; }