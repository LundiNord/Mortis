public class Main {
    static int n;
    public static void main(String[] args) {
        H h=new H();
        if(args.length>0){
            h=new G();
        }
        h.hit();
        if(n==1){
            System.out.println("MARK1");
        }
        if(n==2){
            System.out.println("MARK2");
        }
    }
}
class H{void hit(){Main.n=1;}}
class G extends H{void hit(){Main.n=2;}}
