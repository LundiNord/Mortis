public class Main {
    public static void main(String[] args) {
        double d=0.0/0.0;
        if(d!=d){
            System.out.println("MARK1");
        }
        if(!(d<1)){
            System.out.println("MARK2");
        }
        if(1/0.0>1e300){
            System.out.println("MARK3");
        }
    }
}
