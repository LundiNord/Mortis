import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
L l=new L();
        if(l.indexOf(4)==2){
            System.out.println("MARK1");
        }
        if(l.n>0){
            System.out.println("MARK2");
        }

    }
}
class L extends AbstractList<Integer>{ int n; public Integer get(int i){ n++; return i*2; } public int size(){ return 3; } }