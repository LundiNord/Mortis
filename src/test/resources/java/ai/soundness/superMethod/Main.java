public class Main {
    public static void main(String[] args) {
        G g=new G();
        if(g.f()==3){
            System.out.println("MARK1");
        }
    }
}
class H{int f(){return 1;}}
class G extends H{int f(){return super.f()+2;}}
