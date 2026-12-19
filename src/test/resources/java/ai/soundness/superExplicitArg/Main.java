public class Main {
    public static void main(String[] args) {
        G g=new G(4);
        if(g.a==4){
            System.out.println("MARK1");
        }
    }
}
class H{int a; H(int x){a=x;}}
class G extends H{G(int y){super(y);}}
