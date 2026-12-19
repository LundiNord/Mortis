import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
P[] a=new P[2]; for(int i=0;i<2;i++) a[i]=new P(i); a[0].x=5;
        if(a[0].x==5){
            System.out.println("MARK1");
        }
        if(a[1].x==1){
            System.out.println("MARK2");
        }

    }
}
class P{ int x; P(int x){ this.x=x; } }