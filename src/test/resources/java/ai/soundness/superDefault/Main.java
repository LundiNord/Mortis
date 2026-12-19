import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
D d=new D();
        if(d.g()==11){
            System.out.println("MARK1");
        }

    }
}
interface I{ default int g(){ return 1; } } class D implements I{ public int g(){ return I.super.g()+10; } }