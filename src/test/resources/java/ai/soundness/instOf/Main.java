public class Main {
    public static void main(String[] args) {
        Object o=new G();
        if(o instanceof H){
            System.out.println("MARK1");
        }
        if(o instanceof G){
            System.out.println("MARK2");
        }
        if(args.length>0){
            o="s";
        }
        if(o instanceof String){
            System.out.println("MARK3");
        }
    }
}
class H{}
class G extends H{}
