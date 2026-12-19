public class Main {
    public static void main(String[] args) {
        double d=0.1+0.2;
        if(d!=0.3){
            System.out.println("MARK1");
        }
        float f=0.1f;
        if(f!=0.1){
            System.out.println("MARK2");
        }
        float g=16777216f;
        if(g+1==g){
            System.out.println("MARK3");
        }
    }
}
