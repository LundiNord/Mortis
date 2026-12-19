public class Main {
    public static void main(String[] args) {
        G g=new G();
        if(g.v==2){
            System.out.println("MARK1");
        }
        if(g.sup()==1){
            System.out.println("MARK2");
        }
        if(((H)g).v==1){
            System.out.println("MARK3");
        }
        if(g.get()==1){
            System.out.println("MARK4");
        }
    }
}
class H{int v=1; int get(){return v;}}
class G extends H{int v=2; int sup(){return super.v;}}
