import { http } from '@/utils/request'

/** 在售菜单（按分类）→ [{id,name,type,items:[{id,kind,name,price,image,description,stock,sales,isRecommend,flavors,setmealDishes}]}] */
export const getMenu = () => http.get('/app/menu')
