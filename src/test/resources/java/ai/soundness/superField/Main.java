public class Main {
    public static void main(String[] args) {
        G g=new G();
        g.set();
        if(g.get()==5){
            System.out.println("MARK1");
        }
    }
}
class H{protected int a; int get(){return a;}}
class G extends H{void set(){a=5;}}
