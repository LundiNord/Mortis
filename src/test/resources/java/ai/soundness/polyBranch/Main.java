public class Main {
    public static void main(String[] args) {
        H h=new H();
        if(args.length>0){
            h=new G();
        }
        int r=h.f();
        if(r==1){
            System.out.println("MARK1");
        }
        if(r==2){
            System.out.println("MARK2");
        }
    }
}
class H{int f(){return 1;}}
class G extends H{int f(){return 2;}}
