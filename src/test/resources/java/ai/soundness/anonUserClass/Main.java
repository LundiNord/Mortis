public class Main {
    public static void main(String[] args) {
        Shape s=new Shape(){
            int area(){
                System.out.println("MARK1");
                return 5;
            }
        };
        if(s.area()==5){
            System.out.println("MARK2");
        }
        if(s.twice()==10){
            System.out.println("MARK3");
        }
    }
}
class Shape{int area(){return 1;} int twice(){return area()*2;}}
