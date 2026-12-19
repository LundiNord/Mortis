public class Main {
    public static void main(String[] args) {
        H h;
        if(args.length>0){
            h=new G();
        }else{
            h=new H();
        }
        if(h.f()==1){
            System.out.println("MARK1");
        }
        if(h.f()==2){
            System.out.println("MARK2");
        }
    }
}
class H{int f(){return 1;}}
class G extends H{int f(){return 2;}}
