public class Main {
    static int x=1;
    public static void main(String[] args) {
        if(x==1){
            System.out.println("MARK1");
        }
        int x=2;
        if(x==2){
            System.out.println("MARK2");
        }
        if(Main.x==1){
            System.out.println("MARK3");
        }
    }
}
