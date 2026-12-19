import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
P f=null,l=null; for(int i=0;i<3;i++){ P p=new P(); p.v=i; if(f==null) f=p; l=p; } l.v=50;
        if(f.v==0){
            System.out.println("MARK1");
        }
        if(l.v==50){
            System.out.println("MARK2");
        }
        if(f!=l){
            System.out.println("MARK3");
        }

    }
}
class P{ int v; }