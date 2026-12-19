import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
int s=0; S[] l={new C(2),new Q(3)}; for(S x:l) s+=x.area();
        if(s==21){
            System.out.println("MARK1");
        }

    }
}
interface S{ int area(); } class C implements S{ int r; C(int r){ this.r=r; } public int area(){ return 3*r*r; } } class Q implements S{ int r; Q(int r){ this.r=r; } public int area(){ return r*r; } }