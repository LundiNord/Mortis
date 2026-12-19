public class Main {
    public static void main(String[] args) {
        H h=new H();
        if(args.length>0){
            h=new G();
        }
        if(h.f()==2){
            System.out.println("MARK1");
        }
    }
}
class H{int f(){return 1;}}
class G extends H{int f(){return 2;}}
