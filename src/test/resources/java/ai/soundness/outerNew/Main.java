import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
O a=new O(); O.I i=a.new I(); i.hit();
        if(a.v==11){
            System.out.println("MARK1");
        }

    }
}
class O{ int v=1; class I{ void hit(){ v+=10; } } }