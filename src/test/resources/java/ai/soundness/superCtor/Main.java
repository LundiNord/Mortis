public class Main {
    public static void main(String[] args) {
        G g=new G();
        if(g.a==1){
            System.out.println("MARK1");
        }
        if(g.b==2){
            System.out.println("MARK2");
        }
    }
}
class H{int a; H(){a=1;}}
class G extends H{int b; G(){super(); b=2;}}
