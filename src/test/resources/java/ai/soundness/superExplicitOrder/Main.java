public class Main {
    public static void main(String[] args) {
        G g=new G();
        if(g.b==4){
            System.out.println("MARK1");
        }
        if(g.a==3){
            System.out.println("MARK2");
        }
    }
}
class H{int a; H(int a){this.a=a;}}
class G extends H{int b=a+1; G(){super(3);}}
