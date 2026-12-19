public class Main {
    public static void main(String[] args) {
        G g=new G();
        if(g.b==3){
            System.out.println("MARK1");
        }
    }
}
class H{int a=2;}
class G extends H{int b=a+1;}
