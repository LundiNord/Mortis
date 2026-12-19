public class Main {
    static int call(H h){
        return h.f();
    }
    public static void main(String[] args) {
        if(call(new H())==1){
            System.out.println("MARK1");
        }
        if(call(new G())==2){
            System.out.println("MARK2");
        }
    }
}
class H{int f(){return 1;}}
class G extends H{int f(){return 2;}}
