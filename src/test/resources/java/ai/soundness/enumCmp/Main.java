public class Main {
    public static void main(String[] args) {
        Co c=Co.R;
        if(args.length>0){
            c=Co.G;
        }
        if(c==Co.R){
            System.out.println("MARK1");
        }
        if(c==Co.G){
            System.out.println("MARK2");
        }
        if(c.ordinal()==1){
            System.out.println("MARK3");
        }
    }
}
enum Co{R,G}
