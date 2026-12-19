import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
new O().new I().go();

    }
}
class O{ int x=1; class I{ int x=2; void go(){ if(x==2&&O.this.x==1){
 System.out.println("MARK1");
 } } } }