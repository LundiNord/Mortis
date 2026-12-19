import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
P a=new P(),b=new P(); for(int i=0;i<4;i++){ P t=a; a=b; b=t; a.v++; }
        if(a.v==2){
            System.out.println("MARK1");
        }
        if(b.v==2){
            System.out.println("MARK2");
        }

    }
}
class P{ int v; }