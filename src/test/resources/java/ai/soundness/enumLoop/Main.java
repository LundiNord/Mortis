import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
int s=0; for(E e:E.values()){ s+=e.w; if(e==E.B) s+=100; }
        if(s==106){
            System.out.println("MARK1");
        }
        if(E.valueOf("A").w==1){
            System.out.println("MARK2");
        }
        if(E.C.ordinal()==2){
            System.out.println("MARK3");
        }

    }
}
enum E{ A(1),B(2),C(3); final int w; E(int w){ this.w=w; } }