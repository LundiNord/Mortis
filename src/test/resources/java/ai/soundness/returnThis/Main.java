import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
B b=new B().a(1).a(2);
        if(b.s==3){
            System.out.println("MARK1");
        }

    }
}
class B{ int s; B a(int x){ s+=x; return this; } }