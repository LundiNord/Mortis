import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
P a=new P();
        if(Objects.equals(a,new P())){
            System.out.println("MARK1");
        }
        if(Objects.hash(a)!=0){
            System.out.println("MARK2");
        }
        if(P.n>1){
            System.out.println("MARK3");
        }

    }
}
class P{ static int n; public boolean equals(Object o){ n++; return true; } public int hashCode(){ n++; return 4; } }