public class Main {
    public static void main(String[] args) {
        Co c=Co.R;
        if(args.length>0){
            c=Co.G;
        }
        switch(c){
            case R->{
                System.out.println("MARK1");
            }
            case G->{
                System.out.println("MARK2");
            }
        }
    }
}
enum Co{R,G}
