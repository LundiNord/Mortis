public class Main {
    static int n;
    static boolean t(){
        n++;
        return true;
    }
    public static void main(String[] args) {
        boolean off=false;
        if(off&&t()){
            n=n;
        }
        if(n==0){
            System.out.println("MARK1");
        }
    }
}
