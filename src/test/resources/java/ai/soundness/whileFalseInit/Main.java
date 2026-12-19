public class Main {
    public static void main(String[] args) {
        boolean done=false;
        int i=0;
        while(!done){
            i++;
            if(i>2){
                done=true;
            }
        }
        if(done){
            System.out.println("MARK1");
        }
        if(i==3){
            System.out.println("MARK2");
        }
    }
}
