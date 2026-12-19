public class Main {
    public static void main(String[] args) {
        G g=new G();
        if(g.x==0){
            System.out.println("MARK1");
        }
        if(g.y==5){
            System.out.println("MARK2");
        }
    }
}
class H{H(){init();} void init(){}}
class G extends H{int x=0; int y; void init(){
        x=5;
        y=5;
        System.out.println("MARK3");
}}
