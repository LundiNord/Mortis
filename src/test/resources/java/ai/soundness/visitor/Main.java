import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
int r=new Add(new Num(2),new Num(3)).ac(new Ev());
        if(r==5){
            System.out.println("MARK1");
        }

    }
}
interface V{ int n(Num n); int a(Add a); } interface Ex{ int ac(V v); } class Num implements Ex{ int v; Num(int v){ this.v=v; } public int ac(V x){ return x.n(this); } } class Add implements Ex{ Ex l,r; Add(Ex l,Ex r){ this.l=l; this.r=r; } public int ac(V x){ return x.a(this); } } class Ev implements V{ public int n(Num n){ return n.v; } public int a(Add a){ return a.l.ac(this)+a.r.ac(this); } }