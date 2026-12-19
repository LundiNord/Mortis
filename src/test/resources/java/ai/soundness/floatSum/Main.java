public class Main {
    public static void main(String[] args) {
        float f=0f;
        for(int i=0;i<10;i++){
            f+=0.1f;
        }
        if(f!=1.0f){
            System.out.println("MARK1");
        }
        float a=0.1f;
        float b=0.2f;
        if(a+b==0.3f){
            System.out.println("MARK2");
        }else{
            System.out.println("MARK3");
        }
        double d=a+b;
        if(d!=0.3){
            System.out.println("MARK4");
        }
        float c=1e10f;
        if(c*c>1e19f){
            System.out.println("MARK5");
        }
        if(c*c*c*c*c>1e38f){
            System.out.println("MARK6");
        }
    }
}
