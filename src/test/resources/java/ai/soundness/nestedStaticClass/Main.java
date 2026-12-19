public class Main {
    static class N{
        static int c=2;
        int v=3;
    }
    public static void main(String[] args) {
        if(N.c==2){
            System.out.println("MARK1");
        }
        if(new N().v==3){
            System.out.println("MARK2");
        }
        N.c=4;
        if(N.c==4){
            System.out.println("MARK3");
        }
    }
}
