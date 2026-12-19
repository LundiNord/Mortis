public class Main {
    static int n;
    static boolean t(){
        n++;
        return true;
    }
    public static void main(String[] args) {
        if(args.length==0&&t()){
            System.out.println("MARK3");
        }
        if(n==0){
            System.out.println("MARK1");
        }
        if(n==1){
            System.out.println("MARK2");
        }
    }
}
