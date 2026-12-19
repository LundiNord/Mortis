public class Main {
    public static void main(String[] args) {
        Co.R.v=9;
        if(Co.R.v==9){
            System.out.println("MARK1");
        }
        Co c=Co.R;
        c.v=4;
        if(Co.R.v==4){
            System.out.println("MARK2");
        }
    }
}
enum Co{R,G; int v;}
